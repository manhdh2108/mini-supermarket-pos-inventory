package com.pse.minisupermarket.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.entity.Order;
import com.pse.minisupermarket.entity.OrderItem;
import com.pse.minisupermarket.entity.OrderStatus;
import com.pse.minisupermarket.entity.PaymentMethod;
import com.pse.minisupermarket.repository.OrderItemRepository;
import com.pse.minisupermarket.repository.OrderRepository;
import com.pse.minisupermarket.repository.ProductRepository;
import com.pse.minisupermarket.repository.ProductUnitRepository;
import com.pse.minisupermarket.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class ProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductUnitRepository productUnitRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private Clock clock;

    private String managerToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        managerToken = loginAndGetToken("quanly01");
        cashierToken = loginAndGetToken("thungan01");
    }

    @Test
    void api4_shouldSearchProductsAndRestrictIncludeInactiveToManager() throws Exception {
        // Thu ngân yêu cầu includeInactive=true vẫn chỉ thấy 5 sản phẩm đang bán (không thấy SP005)
        mockMvc.perform(get("/api/v1/products")
                        .param("includeInactive", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(5));

        // Quản lý yêu cầu includeInactive=true thấy đủ 6 sản phẩm gồm cả SP005
        mockMvc.perform(get("/api/v1/products")
                        .param("includeInactive", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(6));

        // Tìm theo SKU SP001
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "SP001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].sku").value("SP001"))
                .andExpect(jsonPath("$.items[0].units", hasSize(3)));
    }

    @Test
    void api5_shouldGetProductDetailAndReturn404WhenMissing() throws Exception {
        // SP001 có lớp nhập -> hasLayers = true
        mockMvc.perform(get("/api/v1/products/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.sku").value("SP001"))
                .andExpect(jsonPath("$.hasLayers").value(true))
                .andExpect(jsonPath("$.expiryWarnDays").value(nullValue()))
                .andExpect(jsonPath("$.units", hasSize(3)));

        // SP004 có minStockThreshold = null
        mockMvc.perform(get("/api/v1/products/4")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minStockThreshold").value(nullValue()));

        // ID không tồn tại -> 404
        mockMvc.perform(get("/api/v1/products/9999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void api6_shouldCreateSp007AndRejectDuplicatesAndUnauthorizedRole() throws Exception {
        // Tạo SP007 đúng ví dụ API 6
        String sp007Body = """
                {
                  "sku": "SP007",
                  "name": "Trà xanh đóng chai 350ml",
                  "category": "Đồ uống",
                  "baseUnit": "chai",
                  "taxRate": 10.00,
                  "isTaxInclusive": true,
                  "hasExpiry": true,
                  "isDiscrete": true,
                  "minStockThreshold": 12,
                  "expiryWarnDays": null,
                  "units": [
                    { "unitName": "chai", "barcode": "2000000000103", "conversionFactor": 1, "salePrice": 10000, "isBase": true },
                    { "unitName": "thùng 24", "barcode": "2000000000110", "conversionFactor": 24, "salePrice": 220000, "isBase": false }
                  ]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sp007Body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("SP007"))
                .andExpect(jsonPath("$.hasLayers").value(false))
                .andExpect(jsonPath("$.units", hasSize(2)))
                .andExpect(jsonPath("$.units[0].barcode").value("2000000000103"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long createdId = created.get("productId").asLong();

        // Đọc lại SP007 qua API 5
        mockMvc.perform(get("/api/v1/products/" + createdId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SP007"));

        // Trùng SKU -> 409 SKU_DUPLICATE
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sp007Body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SKU_DUPLICATE"));

        // Trùng mã vạch -> 409 BARCODE_DUPLICATE
        String dupBarcode = sp007Body.replace("SP007", "SP008");
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupBarcode))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BARCODE_DUPLICATE"));

        // Thu ngân gọi POST /products -> 403 FORBIDDEN
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sp007Body.replace("SP007", "SP009")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void it11_shouldRejectLockedFieldsWhenUpdatingProductWithLayersOrSales() throws Exception {
        // 1. Sửa SKU của SP001 (đã có lớp nhập) -> 422 FIELD_LOCKED
        String changeSkuBody = """
                {
                  "sku": "SP001-NEW",
                  "name": "Sữa tươi tiệt trùng 180ml",
                  "category": "Sữa & chế phẩm",
                  "baseUnit": "hộp",
                  "taxRate": 8.00,
                  "isTaxInclusive": true,
                  "hasExpiry": true,
                  "isDiscrete": true,
                  "minStockThreshold": 20,
                  "expiryWarnDays": null,
                  "isActive": true,
                  "units": [
                    { "unitId": 1, "unitName": "hộp", "barcode": "2000000000011", "conversionFactor": 1, "salePrice": 8000, "isBase": true, "isActive": true },
                    { "unitId": 2, "unitName": "lốc 4", "barcode": "2000000000028", "conversionFactor": 4, "salePrice": 30000, "isBase": false, "isActive": true },
                    { "unitId": 3, "unitName": "thùng 48", "barcode": "2000000000035", "conversionFactor": 48, "salePrice": 340000, "isBase": false, "isActive": true }
                  ]
                }
                """;

        mockMvc.perform(put("/api/v1/products/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeSkuBody))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("FIELD_LOCKED"))
                .andExpect(jsonPath("$.details[*].field", hasItem("sku")));

        // 2. Tạo 1 dòng bán giả lập cho unitId = 2 (lốc 4) rồi thử sửa conversionFactor -> 422 FIELD_LOCKED
        Order order = new Order();
        order.setOrderCode("HD-TEST-000001");
        order.setIdempotencyKey(UUID.randomUUID().toString());
        order.setCashier(userRepository.findById(1L).orElseThrow());
        order.setBusinessDate(LocalDate.now(clock));
        order.setSubtotal(new BigDecimal("27778"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTaxAmount(new BigDecimal("2222"));
        order.setTotalAmount(new BigDecimal("30000"));
        order.setPaymentMethod(PaymentMethod.CASH);
        order.setCashReceived(new BigDecimal("30000"));
        order.setChangeAmount(BigDecimal.ZERO);
        order.setStatus(OrderStatus.COMPLETED);
        order.setCreatedAt(LocalDateTime.now(clock));
        Order savedOrder = orderRepository.save(order);

        OrderItem item = new OrderItem();
        item.setOrder(savedOrder);
        item.setLineNo(1);
        item.setProduct(productRepository.findById(1L).orElseThrow());
        item.setUnit(productUnitRepository.findById(2L).orElseThrow());
        item.setQuantity(BigDecimal.ONE);
        item.setBaseQuantity(new BigDecimal("4"));
        item.setUnitPrice(new BigDecimal("30000"));
        item.setTaxRate(new BigDecimal("8.00"));
        item.setTaxInclusive(true);
        item.setLineNet(new BigDecimal("27778"));
        item.setTaxAmount(new BigDecimal("2222"));
        item.setLineTotal(new BigDecimal("30000"));
        item.setCostAmount(new BigDecimal("24000"));
        orderItemRepository.save(item);

        String changeFactorBody = changeSkuBody
                .replace("\"SP001-NEW\"", "\"SP001\"")
                .replace("\"conversionFactor\": 4", "\"conversionFactor\": 6");

        mockMvc.perform(put("/api/v1/products/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeFactorBody))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("FIELD_LOCKED"))
                .andExpect(jsonPath("$.details[*].field", hasItem("units[1].conversionFactor")));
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
