package com.pse.minisupermarket.dto.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

// DTO yêu cầu nhập kho theo lô (API 8)
public record CreateReceiptRequest(
        String supplierName,
        OffsetDateTime receivedAt,
        List<ReceiptLineRequest> lines
) {
    public record ReceiptLineRequest(
            Long productId,
            Long unitId,
            BigDecimal quantity,
            BigDecimal unitCost,
            String batchCode,
            LocalDate mfgDate,
            LocalDate expiryDate
    ) {
    }
}
