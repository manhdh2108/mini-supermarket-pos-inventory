package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pse.minisupermarket.entity.OrderItem;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.OrderItemRepository;
import com.pse.minisupermarket.repository.OrderRepository;
import java.math.BigDecimal;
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
class PosOrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ImportLayerRepository importLayerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    private String cashierToken;
    private String managerToken;
    private String warehouseToken;

    @BeforeEach
    void setUp() throws Exception {
        cashierToken = loginAndGetToken("thungan01");
        managerToken = loginAndGetToken("quanly01");
        warehouseToken = loginAndGetToken("kho01");
    }

    @Test
    void t11_e07_quoteCartAndHandleShortageAndErrors() throws Exception {
        // E-07: [{unitId:2, qty:1}, {unitId:4, qty:3}] -> subtotal 42778, tax 3722, total 46500
        String e07Body = """
                { "items": [ { "unitId": 2, "quantity": 1 }, { "unitId": 4, "quantity": 3 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(e07Body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(42778))
                .andExpect(jsonPath("$.discountAmount").value(0))
                .andExpect(jsonPath("$.taxAmount").value(3722))
                .andExpect(jsonPath("$.totalAmount").value(46500))
                .andExpect(jsonPath("$.items[0].enoughStock").value(true))
                .andExpect(jsonPath("$.items[1].enoughStock").value(true));

        // 98 hộp SP001 -> enoughStock: false, không báo lỗi
        mockMvc.perform(post("/api/v1/pos/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"unitId\":1,\"quantity\":98}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].enoughStock").value(false));

        // CART_EMPTY và DUPLICATE_LINE
        mockMvc.perform(post("/api/v1/pos/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CART_EMPTY"));

        mockMvc.perform(post("/api/v1/pos/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"unitId\":1,\"quantity\":1},{\"unitId\":1,\"quantity\":2}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DUPLICATE_LINE"));
    }

    @Test
    void t12_e02_sellOnePackSp001DeductsLayer2WithCost24000() throws Exception {
        String body = """
                { "paymentMethod": "CASH", "cashReceived": 30000, "expectedTotal": 30000,
                  "items": [ { "unitId": 2, "quantity": 1 } ] }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].lots[0].importLayerId").value(2))
                .andExpect(jsonPath("$.items[0].lots[0].baseQty").value(4))
                .andExpect(content().string(not(containsString("costAmount"))))
                .andExpect(content().string(not(containsString("unitCost"))))
                .andReturn();

        long orderId = objectMapper.readTree(result.getResponse().getContentAsString()).get("orderId").asLong();
        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByLineNoAsc(orderId);
        assertThat(items.get(0).getCostAmount()).isEqualByComparingTo("24000");
        assertThat(importLayerRepository.findById(2L).orElseThrow().getAvailableQty()).isEqualByComparingTo("1");
    }

    @Test
    void t12_e03_sellTenBoxesSp001SplitsAcrossLayer2AndLayer3WithCost61000() throws Exception {
        String body = """
                { "paymentMethod": "CASH", "cashReceived": 80000, "expectedTotal": 80000,
                  "items": [ { "unitId": 1, "quantity": 10 } ] }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].lots", hasSize(2)))
                .andExpect(jsonPath("$.items[0].lots[0].importLayerId").value(2))
                .andExpect(jsonPath("$.items[0].lots[0].baseQty").value(5))
                .andExpect(jsonPath("$.items[0].lots[1].importLayerId").value(3))
                .andExpect(jsonPath("$.items[0].lots[1].baseQty").value(5))
                .andReturn();

        long orderId = objectMapper.readTree(result.getResponse().getContentAsString()).get("orderId").asLong();
        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByLineNoAsc(orderId);
        assertThat(items.get(0).getCostAmount()).isEqualByComparingTo("61000");
    }

    @Test
    void t12_e04_sellThirtyWaterBottlesUsesLayer7Only() throws Exception {
        // 30 chai * 5000 = 150000 chưa VAT -> +10% VAT = 165000
        String body = """
                { "paymentMethod": "CASH", "cashReceived": 170000, "expectedTotal": 165000,
                  "items": [ { "unitId": 4, "quantity": 30 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].lots", hasSize(1)))
                .andExpect(jsonPath("$.items[0].lots[0].importLayerId").value(7));

        assertThat(importLayerRepository.findById(7L).orElseThrow().getAvailableQty()).isEqualByComparingTo("0");
        assertThat(importLayerRepository.findById(8L).orElseThrow().getAvailableQty()).isEqualByComparingTo("24");
    }

    @Test
    void t12_e05_sell98BoxesSp001Returns409AndWritesNothing() throws Exception {
        long ordersBefore = orderRepository.count();
        String body = """
                { "paymentMethod": "CASH", "cashReceived": 800000, "expectedTotal": 784000,
                  "items": [ { "unitId": 1, "quantity": 98 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.details[0].unitId").value(1))
                .andExpect(jsonPath("$.details[0].requestedBaseQty").value(98))
                .andExpect(jsonPath("$.details[0].availableBaseQty").value(97));

        assertThat(orderRepository.count()).isEqualTo(ordersBefore);
    }

    @Test
    void t12AndT13_e08_it03_completeAndReplayAndGetReceipt() throws Exception {
        String idemKey = UUID.randomUUID().toString();
        String body = """
                { "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 46500,
                  "items": [ { "unitId": 2, "quantity": 1 }, { "unitId": 4, "quantity": 3 } ] }
                """;

        // E-08: lần đầu 201 Created, changeAmount = 3500, tổng giá vốn = 34500
        MvcResult first = mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderCode").isNotEmpty())
                .andExpect(jsonPath("$.subtotal").value(42778))
                .andExpect(jsonPath("$.taxAmount").value(3722))
                .andExpect(jsonPath("$.totalAmount").value(46500))
                .andExpect(jsonPath("$.cashReceived").value(50000))
                .andExpect(jsonPath("$.changeAmount").value(3500))
                .andReturn();

        JsonNode firstJson = objectMapper.readTree(first.getResponse().getContentAsString());
        long orderId = firstJson.get("orderId").asLong();

        BigDecimal totalCost = orderItemRepository.findByOrderIdOrderByLineNoAsc(orderId).stream()
                .map(OrderItem::getCostAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalCost).isEqualByComparingTo("34500");

        BigDecimal layer2AfterFirst = importLayerRepository.findById(2L).orElseThrow().getAvailableQty();

        // IT-03: gửi lại cùng khóa -> 200 OK + header Idempotent-Replayed: true, cùng orderId, tồn không đổi thêm
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.orderId").value(orderId));

        assertThat(importLayerRepository.findById(2L).orElseThrow().getAvailableQty())
                .isEqualByComparingTo(layer2AfterFirst);

        // Gửi lại cùng Idempotency-Key nhưng khác nội dung -> 409 IDEMPOTENCY_KEY_REUSED, tồn không đổi
        String differentBody = """
                { "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 30000,
                  "items": [ { "unitId": 2, "quantity": 1 } ] }
                """;
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(differentBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));

        assertThat(importLayerRepository.findById(2L).orElseThrow().getAvailableQty())
                .isEqualByComparingTo(layer2AfterFirst);

        // T-13 (API 14): Thu ngân và Quản lý xem được hóa đơn, Kho bị 403, ID không có -> 404
        mockMvc.perform(get("/api/v1/pos/orders/" + orderId + "/receipt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeName").value("Siêu thị Mini PSE"))
                .andExpect(jsonPath("$.printedAt").isNotEmpty())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.totalAmount").value(46500));

        mockMvc.perform(get("/api/v1/pos/orders/" + orderId + "/receipt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/pos/orders/" + orderId + "/receipt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + warehouseToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/pos/orders/999999/receipt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void t12_shouldReturnAllErrorCodesInApi13Table() throws Exception {
        String validBody = """
                { "paymentMethod": "CASH", "cashReceived": 50000, "expectedTotal": 30000,
                  "items": [ { "unitId": 2, "quantity": 1 } ] }
                """;

        // IDEMPOTENCY_KEY_MISSING (thiếu & sai UUID)
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_MISSING"));

        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_MISSING"));

        // PAYMENT_METHOD_UNSUPPORTED
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody.replace("CASH", "VIETQR")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PAYMENT_METHOD_UNSUPPORTED"));

        // PRICE_CHANGED
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody.replace("30000", "25000")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PRICE_CHANGED"))
                .andExpect(jsonPath("$.details[0].newTotal").value(30000));

        // CASH_NOT_ENOUGH
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody.replace("50000", "20000")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CASH_NOT_ENOUGH"));

        // UNIT_NOT_FOUND & PRODUCT_INACTIVE & QTY_INVALID
        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"CASH\",\"cashReceived\":50000,\"expectedTotal\":30000,\"items\":[{\"unitId\":9999,\"quantity\":1}]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UNIT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"CASH\",\"cashReceived\":50000,\"expectedTotal\":2000,\"items\":[{\"unitId\":8,\"quantity\":1}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PRODUCT_INACTIVE"));

        mockMvc.perform(post("/api/v1/pos/orders/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"CASH\",\"cashReceived\":50000,\"expectedTotal\":4000,\"items\":[{\"unitId\":1,\"quantity\":0.5}]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QTY_INVALID"));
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
