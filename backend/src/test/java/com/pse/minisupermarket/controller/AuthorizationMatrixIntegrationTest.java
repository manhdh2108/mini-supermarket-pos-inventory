package com.pse.minisupermarket.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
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

/**
 * IT-06: Kiểm tra toàn bộ các ô bị cấm trong ma trận phân quyền Mục 7.2 đều trả 403 FORBIDDEN.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AuthorizationMatrixIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String cashierToken;
    private String warehouseToken;
    private String managerToken;

    @BeforeEach
    void setUp() throws Exception {
        cashierToken = login("thungan01");
        warehouseToken = login("kho01");
        managerToken = login("quanly01");
    }

    @Test
    void it06_everyForbiddenCellInMatrixMustReturn403Forbidden() throws Exception {
        // API 6 (POST /products): cấm C, W
        assertForbiddenPost("/api/v1/products", cashierToken, "{}");
        assertForbiddenPost("/api/v1/products", warehouseToken, "{}");

        // API 7 (PUT /products/{id}): cấm C, W
        assertForbiddenPut("/api/v1/products/1", cashierToken, "{}");
        assertForbiddenPut("/api/v1/products/1", warehouseToken, "{}");

        // API 8 (POST /inventory/receipts): cấm C
        assertForbiddenPost("/api/v1/inventory/receipts", cashierToken, "{\"lines\":[]}");

        // API 9 (GET /inventory/stock): cấm C
        assertForbiddenGet("/api/v1/inventory/stock", cashierToken);

        // API 10 (GET /inventory/alerts): cấm C
        assertForbiddenGet("/api/v1/inventory/alerts", cashierToken);

        // API 11 (POST /inventory/adjustments): cấm C, W
        assertForbiddenPost("/api/v1/inventory/adjustments", cashierToken, "{}");
        assertForbiddenPost("/api/v1/inventory/adjustments", warehouseToken, "{}");

        // API 12 (POST /pos/orders/quote): cấm W, M
        assertForbiddenPost("/api/v1/pos/orders/quote", warehouseToken, "{\"items\":[]}");
        assertForbiddenPost("/api/v1/pos/orders/quote", managerToken, "{\"items\":[]}");

        // API 13 (POST /pos/orders/complete): cấm W, M
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // API 14 (GET /pos/orders/{id}/receipt): cấm W
        assertForbiddenGet("/api/v1/pos/orders/1/receipt", warehouseToken);

        // API 15 (GET /reports/revenue): cấm C, W
        assertForbiddenGet("/api/v1/reports/revenue?from=2026-12-01&to=2026-12-01", cashierToken);
        assertForbiddenGet("/api/v1/reports/revenue?from=2026-12-01&to=2026-12-01", warehouseToken);

        // API 16 (GET /reports/stock-movement): cấm C
        assertForbiddenGet("/api/v1/reports/stock-movement?from=2026-12-01&to=2026-12-01", cashierToken);
    }

    private void assertForbiddenGet(String url, String token) throws Exception {
        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private void assertForbiddenPost(String url, String token, String body) throws Exception {
        mockMvc.perform(post(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private void assertForbiddenPut(String url, String token, String body) throws Exception {
        mockMvc.perform(put(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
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
