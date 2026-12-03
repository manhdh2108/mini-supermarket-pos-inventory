package com.pse.minisupermarket.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class StockAndAlertIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String warehouseToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        warehouseToken = loginAndGetToken("kho01");
        cashierToken = loginAndGetToken("thungan01");
    }

    @Test
    void e01_api9ShouldReturnSp001Physical107Sellable97InFefoOrder() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("productId", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sku").value("SP001"))
                .andExpect(jsonPath("$[0].physicalQty").value(107))
                .andExpect(jsonPath("$[0].sellableQty").value(97))
                .andExpect(jsonPath("$[0].minStockThreshold").value(20))
                .andExpect(jsonPath("$[0].batches[*].batchCode",
                        contains("L-HETHAN", "L-HOMNAY", "L-CANHAN", "L-XA-A", "L-XA-B")))
                .andExpect(jsonPath("$[0].batches[0].sellable").value(false))
                .andExpect(jsonPath("$[0].batches[0].daysToExpiry").value(-1))
                .andExpect(jsonPath("$[0].batches[1].sellable").value(true))
                .andExpect(jsonPath("$[0].batches[2].layers", hasSize(2)));

        // Hàng không HSD SP002 trả expiryDate = null, daysToExpiry = null theo thứ tự FIFO
        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("productId", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].batches[*].batchCode", contains("PN-SEED-01", "PN-SEED-02")))
                .andExpect(jsonPath("$[0].batches[0].expiryDate").value(nullValue()))
                .andExpect(jsonPath("$[0].batches[0].daysToExpiry").value(nullValue()));
    }

    @Test
    void e06_api10ShouldReturnExactAlertsExcludingInactiveSp005() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/alerts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isOk())
                // lowStock sắp theo sellableQty tăng dần: SP006 (0), SP003 (8)
                .andExpect(jsonPath("$.lowStock[*].sku", contains("SP006", "SP003")))
                // nearExpiry sắp theo daysToExpiry tăng dần: L-HOMNAY (0), L-BM01 (2), L-CANHAN (3)
                .andExpect(jsonPath("$.nearExpiry[*].batchCode", contains("L-HOMNAY", "L-BM01", "L-CANHAN")))
                .andExpect(jsonPath("$.nearExpiry[2].qty").value(20))
                // expired: L-HETHAN (-1, qty 10)
                .andExpect(jsonPath("$.expired[*].batchCode", contains("L-HETHAN")))
                .andExpect(jsonPath("$.expired[0].qty").value(10))
                // thresholdNotSet: chỉ SP004 (SP005 bị loại vì ngừng bán)
                .andExpect(jsonPath("$.thresholdNotSet[*].sku", contains("SP004")));
    }

    @Test
    void shouldForbidCashierFromCallingStockAndAlerts() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/stock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/inventory/alerts")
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
