package com.pse.minisupermarket.dto.event;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Sự kiện đẩy thời gian thực (SSE) khi quản lý/kho thay đổi giá hoặc tồn kho.
 */
public record RealtimeEvent(
        String type,
        List<Long> productIds,
        String message,
        OffsetDateTime occurredAt
) {
}
