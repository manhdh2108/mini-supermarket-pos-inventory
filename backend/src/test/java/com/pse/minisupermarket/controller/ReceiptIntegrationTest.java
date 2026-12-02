package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.InventoryLedgerRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class ReceiptIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ImportLayerRepository importLayerRepository;

    @Autowired
    private InventoryLedgerRepository inventoryLedgerRepository;

    @Autowired
    private Clock clock;

    private String warehouseToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        warehouseToken = loginAndGetToken("kho01");
        cashierToken = loginAndGetToken("thungan01");
    }

    @Test
    void shouldCreateReceiptMatchingApi8ExampleWithTwoLayersAndTwoLedgers() throws Exception {
        long layersBefore = importLayerRepository.count();
        long ledgersBefore = inventoryLedgerRepository.findAll().size();
        LocalDate today = LocalDate.now(clock);

        String body = """
                {
                  "supplierName": "Công ty Phân phối A",
                  "receivedAt": "%sT09:00:00+07:00",
                  "lines": [
                    { "productId": 1, "unitId": 3, "quantity": 2, "unitCost": 290000,
                      "batchCode": "L-2612", "mfgDate": "%s", "expiryDate": "%s" },
                    { "productId": 2, "unitId": 5, "quantity": 1, "unitCost": 84000 }
                  ]
                }
                """.formatted(today, today.minusDays(10), today.plusDays(80));

        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptCode").isNotEmpty())
                .andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.lines[0].lineNo").value(1))
                .andExpect(jsonPath("$.lines[0].batchCode").value("L-2612"))
                .andExpect(jsonPath("$.lines[0].baseQuantity").value(96))
                .andExpect(jsonPath("$.lines[0].unitCostBase").value(6041.67))
                .andExpect(jsonPath("$.lines[1].lineNo").value(2))
                .andExpect(jsonPath("$.lines[1].expiryDate").value(nullValue()))
                .andExpect(jsonPath("$.lines[1].baseQuantity").value(24))
                .andExpect(jsonPath("$.lines[1].unitCostBase").value(3500.0))
                .andExpect(jsonPath("$.warnings", hasSize(0)));

        assertThat(importLayerRepository.count()).isEqualTo(layersBefore + 2);
        assertThat(inventoryLedgerRepository.findAll()).hasSize((int) ledgersBefore + 2);
    }

    @Test
    void shouldReturnNearExpiryWarningWhenReceivingNearExpiryLot() throws Exception {
        LocalDate today = LocalDate.now(clock);
        String body = """
                {
                  "supplierName": "NCC Sữa",
                  "lines": [
                    { "productId": 1, "unitId": 1, "quantity": 10, "unitCost": 6000,
                      "batchCode": "L-NEAR-TEST", "expiryDate": "%s" }
                  ]
                }
                """.formatted(today.plusDays(2));

        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.warnings", hasSize(1)))
                .andExpect(jsonPath("$.warnings[0].lineNo").value(1))
                .andExpect(jsonPath("$.warnings[0].reason").value("NEAR_EXPIRY"));
    }

    @Test
    void it08_shouldReturnAllReceiptInvalidReasonsWithoutWritingAnyRows() throws Exception {
        long layersBefore = importLayerRepository.count();
        LocalDate today = LocalDate.now(clock);

        // 1. LINES_EMPTY
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RECEIPT_INVALID"))
                .andExpect(jsonPath("$.details[0].reason").value("LINES_EMPTY"));

        // 2. Gom nhiều lỗi trên nhiều dòng: PRODUCT_NOT_FOUND, UNIT_NOT_OF_PRODUCT, QTY_NOT_POSITIVE,
        //    QTY_FRACTIONAL, COST_NEGATIVE, BATCH_REQUIRED, EXPIRY_REQUIRED, EXPIRY_PASSED,
        //    MFG_AFTER_EXPIRY, BATCH_EXPIRY_MISMATCH
        String multiErrorsBody = """
                {
                  "lines": [
                    { "productId": 9999, "unitId": 1, "quantity": 1, "unitCost": 1000 },
                    { "productId": 1, "unitId": 4, "quantity": 0, "unitCost": -5, "batchCode": "", "expiryDate": null },
                    { "productId": 1, "unitId": 1, "quantity": 0.5, "unitCost": 6000, "batchCode": "L-PAST", "mfgDate": "%s", "expiryDate": "%s" },
                    { "productId": 1, "unitId": 1, "quantity": 5, "unitCost": 6000, "batchCode": "L-CANHAN", "expiryDate": "%s" }
                  ]
                }
                """.formatted(today.plusDays(1), today.minusDays(1), today.plusDays(30));

        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiErrorsBody))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RECEIPT_INVALID"))
                .andExpect(jsonPath("$.details[*].reason", hasItem("PRODUCT_NOT_FOUND")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("UNIT_NOT_OF_PRODUCT")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("QTY_NOT_POSITIVE")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("COST_NEGATIVE")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("BATCH_REQUIRED")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("EXPIRY_REQUIRED")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("QTY_FRACTIONAL")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("EXPIRY_PASSED")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("MFG_AFTER_EXPIRY")))
                .andExpect(jsonPath("$.details[*].reason", hasItem("BATCH_EXPIRY_MISMATCH")));

        // Không có lớp nào được ghi khi có lỗi
        assertThat(importLayerRepository.count()).isEqualTo(layersBefore);
    }

    @Test
    void shouldForbidCashierFromCreatingReceipt() throws Exception {
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[]}"))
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
