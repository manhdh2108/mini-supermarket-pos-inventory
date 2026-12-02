package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.service.InventoryQueryService;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ProductLookupIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryQueryService inventoryQueryService;

    @Autowired
    private Clock clock;

    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        // Đăng nhập lấy token thu ngân để gọi API tra mã
        String body = objectMapper.writeValueAsString(Map.of("username", "thungan01", "password", "Dev@12345"));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        cashierToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void shouldLookupSp001PackMatchingApi3Example() throws Exception {
        LocalDate today = LocalDate.now(clock);

        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000028")
                        .param("quantity", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.sku").value("SP001"))
                .andExpect(jsonPath("$.name").value("Sữa tươi tiệt trùng 180ml"))
                .andExpect(jsonPath("$.baseUnit").value("hộp"))
                .andExpect(jsonPath("$.hasExpiry").value(true))
                .andExpect(jsonPath("$.isDiscrete").value(true))
                .andExpect(jsonPath("$.taxRate").value(8.0))
                .andExpect(jsonPath("$.isTaxInclusive").value(true))
                .andExpect(jsonPath("$.unit.unitId").value(2))
                .andExpect(jsonPath("$.unit.unitName").value("lốc 4"))
                .andExpect(jsonPath("$.unit.barcode").value("2000000000028"))
                .andExpect(jsonPath("$.unit.conversionFactor").value(4))
                .andExpect(jsonPath("$.unit.salePrice").value(30000))
                .andExpect(jsonPath("$.sellableBaseQty").value(97))
                .andExpect(jsonPath("$.suggestedLots", hasSize(1)))
                .andExpect(jsonPath("$.suggestedLots[0].importLayerId").value(2))
                .andExpect(jsonPath("$.suggestedLots[0].batchCode").value("L-HOMNAY"))
                .andExpect(jsonPath("$.suggestedLots[0].expiryDate").value(today.toString()))
                .andExpect(jsonPath("$.suggestedLots[0].nearExpiry").value(true))
                .andExpect(jsonPath("$.suggestedLots[0].baseQty").value(4))
                .andExpect(jsonPath("$.enoughStock").value(true));
    }

    @Test
    void shouldReturnNullExpiryDateForNonExpiryProduct() throws Exception {
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000042")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SP002"))
                .andExpect(jsonPath("$.suggestedLots[0].batchCode").value("PN-SEED-01"))
                .andExpect(jsonPath("$.suggestedLots[0].expiryDate").value(nullValue()))
                .andExpect(jsonPath("$.suggestedLots[0].nearExpiry").value(false))
                .andExpect(jsonPath("$.enoughStock").value(true));
    }

    @Test
    void shouldReturnEnoughStockFalseWhenStockShortageWithoutError() throws Exception {
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000011")
                        .param("quantity", "98")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellableBaseQty").value(97))
                .andExpect(jsonPath("$.enoughStock").value(false));
    }

    @Test
    void shouldReturn404WhenBarcodeNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "9999999999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void shouldReturn422ProductInactiveForSp005() throws Exception {
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000080")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PRODUCT_INACTIVE"));
    }

    @Test
    void shouldValidateFractionalAndNonPositiveQuantity() throws Exception {
        // Hàng đếm rời SP001 không nhận số lẻ 0.5
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000011")
                        .param("quantity", "0.5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QTY_INVALID"));

        // Số lượng <= 0 bị từ chối
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000011")
                        .param("quantity", "0")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QTY_INVALID"));

        // Hàng cân ký SP004 (isDiscrete = false) cho phép 1.5 kg
        mockMvc.perform(get("/api/v1/products/lookup")
                        .param("barcode", "2000000000073")
                        .param("quantity", "1.5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SP004"))
                .andExpect(jsonPath("$.enoughStock").value(true));
    }

    @Test
    void e01AndIt02_shouldCalculateSellableAndPhysicalQtyAcrossDates() {
        LocalDate today = LocalDate.now(clock);

        // E-01: ngày D, SP001 có tồn bán được 97 và tồn vật lý 107
        assertThat(inventoryQueryService.calculateSellableQty(1L, today)).isEqualByComparingTo("97");
        assertThat(inventoryQueryService.calculatePhysicalQty(1L)).isEqualByComparingTo("107");

        // IT-02: sang ngày D + 1, lô L-HOMNAY (5 hộp) bị loại -> tồn bán được còn 92
        assertThat(inventoryQueryService.calculateSellableQty(1L, today.plusDays(1))).isEqualByComparingTo("92");
    }
}
