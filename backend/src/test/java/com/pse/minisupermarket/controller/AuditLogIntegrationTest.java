package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.entity.AuditLog;
import com.pse.minisupermarket.repository.AuditLogRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Kiểm thử tích hợp NFR-008: mọi thao tác nghiệp vụ quan trọng đều ghi nhật ký vào bảng audit_logs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class AuditLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private Clock clock;

    @Test
    void nfr008_shouldRecordAuditLogsForLoginProductReceiptOrderAndAdjustment() throws Exception {
        int beforeCount = auditLogRepository.findAll().size();
        LocalDate today = LocalDate.now(clock);

        // 1. Đăng nhập (LOGIN)
        String managerToken = login("quanly01");
        String cashierToken = login("thungan01");

        // 2. Tạo sản phẩm mới (PRODUCT_CREATE)
        String createProductBody = """
                {
                  "sku": "SP-AUDIT-01",
                  "name": "Sản phẩm kiểm thử Audit",
                  "category": "Kiểm thử",
                  "baseUnit": "cái",
                  "taxRate": 8,
                  "isTaxInclusive": true,
                  "hasExpiry": false,
                  "isDiscrete": true,
                  "minStockThreshold": 5,
                  "units": [
                    { "unitName": "Cái", "barcode": "8939999000011", "conversionFactor": 1, "salePrice": 15000, "isBase": true }
                  ]
                }
                """;
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProductBody))
                .andExpect(status().isCreated());

        // 3. Nhập kho (RECEIPT_CREATE)
        String receiptBody = """
                {
                  "supplierName": "NCC Audit",
                  "lines": [
                    { "productId": 1, "unitId": 1, "quantity": 5, "unitCost": 6000,
                      "batchCode": "L-AUDIT-01", "expiryDate": "%s" }
                  ]
                }
                """.formatted(today.plusDays(45));
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(receiptBody))
                .andExpect(status().isCreated());

        // 4. Chốt đơn POS (ORDER_COMPLETE)
        String posBody = """
                { "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 30000,
                  "items": [ { "unitId": 2, "quantity": 1 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(posBody))
                .andExpect(status().isCreated());

        // 5. Điều chỉnh tồn kho (STOCK_ADJUST)
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"importLayerId\":5,\"qtyChange\":-1,\"reason\":\"Kiểm thử ghi nhật ký audit\"}"))
                .andExpect(status().isCreated());

        List<AuditLog> allLogs = auditLogRepository.findAll();
        assertThat(allLogs).hasSizeGreaterThanOrEqualTo(beforeCount + 6);

        assertThat(auditLogRepository.findByActionOrderByCreatedAtDesc("LOGIN")).isNotEmpty();
        assertThat(auditLogRepository.findByActionOrderByCreatedAtDesc("PRODUCT_CREATE"))
                .anySatisfy(l -> assertThat(l.getDetail()).contains("SP-AUDIT-01"));
        assertThat(auditLogRepository.findByActionOrderByCreatedAtDesc("RECEIPT_CREATE"))
                .anySatisfy(l -> assertThat(l.getDetail()).contains("receiptCode="));
        assertThat(auditLogRepository.findByActionOrderByCreatedAtDesc("ORDER_COMPLETE"))
                .anySatisfy(l -> assertThat(l.getDetail()).contains("orderCode="));
        assertThat(auditLogRepository.findByActionOrderByCreatedAtDesc("STOCK_ADJUST"))
                .anySatisfy(l -> assertThat(l.getDetail()).contains("Kiểm thử ghi nhật ký audit"));
    }

    private String login(String username) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", "Dev@12345"));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
