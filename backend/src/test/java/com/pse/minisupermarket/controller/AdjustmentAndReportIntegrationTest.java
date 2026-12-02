package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.entity.ImportLayer;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.service.InventoryQueryService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class AdjustmentAndReportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ImportLayerRepository importLayerRepository;

    @Autowired
    private InventoryQueryService inventoryQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock clock;

    private String managerToken;
    private String warehouseToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        managerToken = loginAndGetToken("quanly01");
        warehouseToken = loginAndGetToken("kho01");
        cashierToken = loginAndGetToken("thungan01");
    }

    @Test
    void it09_shouldValidateAllAdjustmentCasesAndCheckDbConstraint() throws Exception {
        // 1. Thành công: Quản lý điều chỉnh -3 trên lớp 5 -> 201
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-3,\"reason\":\"Hàng vỡ khi kiểm kệ\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.voucherCode").isNotEmpty())
                .andExpect(jsonPath("$.qtyBefore").value(48))
                .andExpect(jsonPath("$.qtyChange").value(-3))
                .andExpect(jsonPath("$.qtyAfter").value(45))
                .andExpect(jsonPath("$.reason").value("Hàng vỡ khi kiểm kệ"));

        // 2. Vượt tồn hiện có -> 409 ADJUST_EXCEEDS_STOCK
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-100,\"reason\":\"Kiểm tra vượt tồn\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ADJUST_EXCEEDS_STOCK"))
                .andExpect(jsonPath("$.details[0].availableQty").value(45));

        // 3. Lý do ngắn (< 5 ký tự sau trim) -> 422 VALIDATION_ERROR
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-1,\"reason\":\"  abc  \"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // 4. qtyChange = 0 -> 422 QTY_INVALID
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":0,\"reason\":\"Lý do đủ dài\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QTY_INVALID"));

        // 5. Thu ngân và Kho gọi -> 403 FORBIDDEN
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-1,\"reason\":\"Lý do đủ dài\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-1,\"reason\":\"Lý do đủ dài\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // 6. Ràng buộc CHECK ở CSDL: insert ADJUSTMENT không có reason bị MySQL từ chối
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO inventory_ledgers (voucher_type, voucher_code, import_layer_id, qty_change, qty_before, qty_after, reason, created_by) "
                        + "VALUES ('ADJUSTMENT', 'DC-SQL-TEST', 5, -1, 45, 44, NULL, 4)"
        ))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_ledgers_adjust_reason");
    }

    @Test
    void e09AndE10_shouldComputeStockMovementBeforeAndAfterAdjustment() throws Exception {
        String today = LocalDate.now(clock).toString();

        // E-09: trên seed sạch, SP001 opening 107, phát sinh 0, closing 107
        mockMvc.perform(get("/api/v1/reports/stock-movement")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].sku").value("SP001"))
                .andExpect(jsonPath("$.rows[0].openingQty").value(107))
                .andExpect(jsonPath("$.rows[0].receiptQty").value(0))
                .andExpect(jsonPath("$.rows[0].saleQty").value(0))
                .andExpect(jsonPath("$.rows[0].adjustInQty").value(0))
                .andExpect(jsonPath("$.rows[0].adjustOutQty").value(0))
                .andExpect(jsonPath("$.rows[0].closingQty").value(107));

        // E-10: Quản lý điều chỉnh -3 trên lớp 5 rồi chạy lại E-09
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-3,\"reason\":\"Hàng vỡ khi kiểm kệ\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/reports/stock-movement")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].sku").value("SP001"))
                .andExpect(jsonPath("$.rows[0].openingQty").value(107))
                .andExpect(jsonPath("$.rows[0].adjustOutQty").value(3))
                .andExpect(jsonPath("$.rows[0].closingQty").value(104));

        assertThat(importLayerRepository.findById(5L).orElseThrow().getAvailableQty()).isEqualByComparingTo("45");
    }

    @Test
    void it10AndRevenueAfterE08_shouldMatchApi15ExampleAndReconcileLedger() throws Exception {
        LocalDate today = LocalDate.now(clock);

        // 1. Nhập thêm 10 hộp SP001
        String receiptBody = """
                {
                  "supplierName": "NCC Đối Soát",
                  "lines": [
                    { "productId": 1, "unitId": 1, "quantity": 10, "unitCost": 6000,
                      "batchCode": "L-DS01", "expiryDate": "%s" }
                  ]
                }
                """.formatted(today.plusDays(30));
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(receiptBody))
                .andExpect(status().isCreated());

        // 2. Bán giỏ E-07 / E-08 (1 lốc 4 SP001 + 3 chai SP002)
        String posBody = """
                { "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 46500,
                  "items": [ { "unitId": 2, "quantity": 1 }, { "unitId": 4, "quantity": 3 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBody))
                .andExpect(status().isCreated());

        // 3. Điều chỉnh -3 trên lớp 5
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-3,\"reason\":\"Hàng vỡ khi kiểm kệ\"}"))
                .andExpect(status().isCreated());

        // Kiểm tra API 15 báo cáo doanh thu đúng ví dụ sau E-08 và đủ 7 ngày trong khoảng
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", today.toString())
                        .param("to", today.plusDays(6).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCount").value(1))
                .andExpect(jsonPath("$.netRevenue").value(42778))
                .andExpect(jsonPath("$.taxAmount").value(3722))
                .andExpect(jsonPath("$.grossSales").value(46500))
                .andExpect(jsonPath("$.costOfGoods").value(34500))
                .andExpect(jsonPath("$.grossProfit").value(8278))
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.days[0].orderCount").value(1))
                .andExpect(jsonPath("$.days[1].orderCount").value(0));

        // IT-10: đối soát closingQty == physicalQty cho mọi sản phẩm
        MvcResult movementResult = mockMvc.perform(get("/api/v1/reports/stock-movement")
                        .param("from", today.toString())
                        .param("to", today.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode rows = objectMapper.readTree(movementResult.getResponse().getContentAsString()).get("rows");
        for (JsonNode row : rows) {
            long productId = row.get("productId").asLong();
            BigDecimal closingQty = new BigDecimal(row.get("closingQty").asText());
            BigDecimal physicalQty = inventoryQueryService.calculatePhysicalQty(productId);
            assertThat(closingQty).isEqualByComparingTo(physicalQty);
        }

        // IT-10: tổng qty_change của từng lớp trong sổ cái == available_qty của lớp đó
        List<ImportLayer> allLayers = importLayerRepository.findAll();
        for (ImportLayer layer : allLayers) {
            BigDecimal ledgerSum = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(qty_change), 0) FROM inventory_ledgers WHERE import_layer_id = ?",
                    BigDecimal.class,
                    layer.getId()
            );
            assertThat(ledgerSum).isEqualByComparingTo(layer.getAvailableQty());
        }
    }

    @Test
    void shouldRejectInvalidDateRangesAndUnauthorizedReportAccess() throws Exception {
        LocalDate today = LocalDate.now(clock);

        // from > to -> 422 DATE_RANGE_INVALID
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", today.plusDays(1).toString())
                        .param("to", today.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DATE_RANGE_INVALID"));

        // Khoảng > 93 ngày -> 422 DATE_RANGE_INVALID
        mockMvc.perform(get("/api/v1/reports/stock-movement")
                        .param("from", today.toString())
                        .param("to", today.plusDays(94).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DATE_RANGE_INVALID"));

        // Phân quyền: Kho không được gọi báo cáo doanh thu; Thu ngân không được gọi nhập-xuất-tồn
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", today.toString())
                        .param("to", today.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/reports/stock-movement")
                        .param("from", today.toString())
                        .param("to", today.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private String loginAndGetToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", "Dev@12345"));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}
