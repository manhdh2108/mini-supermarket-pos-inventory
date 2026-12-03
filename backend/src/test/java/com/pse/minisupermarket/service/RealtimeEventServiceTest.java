package com.pse.minisupermarket.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RealtimeEventServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-03T04:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));

    @Test
    void subscribeAndPublishDoesNotThrow() {
        RealtimeEventService service = new RealtimeEventService(clock);
        SseEmitter emitter = service.subscribe();
        assertNotNull(emitter);

        assertDoesNotThrow(() -> service.publishAfterCommit(
                "PRODUCT_UPDATED",
                List.of(1L),
                "Quản lý vừa cập nhật sản phẩm Mì tôm"
        ));
    }
}
