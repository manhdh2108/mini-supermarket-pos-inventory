package com.pse.minisupermarket.dto.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

// DTO phản hồi sau khi điều chỉnh tồn (API 11)
public record AdjustmentResponse(
        String voucherCode,
        Long importLayerId,
        Long productId,
        String sku,
        String batchCode,
        BigDecimal qtyBefore,
        BigDecimal qtyChange,
        BigDecimal qtyAfter,
        String reason,
        CreatedByDto createdBy,
        OffsetDateTime createdAt
) {
    public record CreatedByDto(
            Long id,
            String fullName
    ) {
    }
}
