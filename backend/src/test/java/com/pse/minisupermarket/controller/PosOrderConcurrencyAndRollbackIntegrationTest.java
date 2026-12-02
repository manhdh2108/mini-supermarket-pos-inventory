package com.pse.minisupermarket.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.pse.minisupermarket.dto.pos.CartItemRequest;
import com.pse.minisupermarket.dto.pos.CompleteOrderRequest;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.ImportLayerRepository;
import com.pse.minisupermarket.repository.OrderItemRepository;
import com.pse.minisupermarket.repository.OrderRepository;
import com.pse.minisupermarket.service.PosOrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("dev")
class PosOrderConcurrencyAndRollbackIntegrationTest {

    @Autowired
    private PosOrderService posOrderService;

    @Autowired
    private ImportLayerRepository importLayerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @SpyBean
    private OrderItemRepository orderItemRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUpOrdersAndRestoreSeedLayers() {
        reset(orderItemRepository);
        jdbcTemplate.execute("DELETE FROM inventory_ledgers WHERE voucher_type = 'SALE'");
        jdbcTemplate.execute("DELETE FROM order_item_layers");
        jdbcTemplate.execute("DELETE FROM order_items");
        jdbcTemplate.execute("DELETE FROM orders");
        jdbcTemplate.execute("UPDATE import_layers SET available_qty = initial_qty");
    }

    @Test
    void it04_twoCashiersSellingLast8PacksSp003Concurrently50Times() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int round = 1; round <= 50; round++) {
                // Đặt lại tồn lớp 9 (SP003) về đúng 8 gói trước mỗi vòng
                jdbcTemplate.execute("UPDATE import_layers SET available_qty = 8.000 WHERE id = 9");

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                CompleteOrderRequest req = new CompleteOrderRequest(
                        "CASH",
                        new BigDecimal("120000"),
                        new BigDecimal("120000"),
                        List.of(new CartItemRequest(6L, new BigDecimal("8")))
                );

                Future<String> f1 = executor.submit(() -> runSell(1L, req, ready, start));
                Future<String> f2 = executor.submit(() -> runSell(2L, req, ready, start));

                ready.await();
                start.countDown();

                String r1 = f1.get();
                String r2 = f2.get();

                // Đúng 1 đơn thành công và 1 đơn nhận INSUFFICIENT_STOCK
                assertThat(List.of(r1, r2))
                        .as("Vòng %d", round)
                        .containsExactlyInAnyOrder("OK", ErrorCode.INSUFFICIENT_STOCK.name());

                BigDecimal remaining = importLayerRepository.findById(9L).orElseThrow().getAvailableQty();
                assertThat(remaining).isEqualByComparingTo("0");
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void it05_exceptionAfterSavingOrderRollsBackEntireTransaction() {
        long ordersBefore = orderRepository.count();
        BigDecimal layer2Before = importLayerRepository.findById(2L).orElseThrow().getAvailableQty();

        // Giả lập lỗi ném ra ngay sau khi đã ghi orders
        doThrow(new RuntimeException("Simulated DB failure after order insert"))
                .when(orderItemRepository).save(any());

        CompleteOrderRequest req = new CompleteOrderRequest(
                "CASH",
                new BigDecimal("30000"),
                new BigDecimal("30000"),
                List.of(new CartItemRequest(2L, BigDecimal.ONE))
        );

        assertThatThrownBy(() -> posOrderService.complete(UUID.randomUUID().toString(), req, 1L))
                .isInstanceOf(RuntimeException.class);

        // Không còn dòng orders nào và tồn lớp 2 giữ nguyên
        assertThat(orderRepository.count()).isEqualTo(ordersBefore);
        assertThat(importLayerRepository.findById(2L).orElseThrow().getAvailableQty())
                .isEqualByComparingTo(layer2Before);
    }

    private String runSell(Long cashierId, CompleteOrderRequest req, CountDownLatch ready, CountDownLatch start) {
        try {
            ready.countDown();
            start.await();
            posOrderService.complete(UUID.randomUUID().toString(), req, cashierId);
            return "OK";
        } catch (BusinessException ex) {
            return ex.getErrorCode().name();
        } catch (Exception ex) {
            return "ERR:" + ex.getClass().getSimpleName() + ":" + ex.getMessage();
        }
    }
}
