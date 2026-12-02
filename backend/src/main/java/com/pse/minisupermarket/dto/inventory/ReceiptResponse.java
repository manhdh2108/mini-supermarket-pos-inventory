package com.pse.minisupermarket.dto.inventory;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

// DTO phản hồi sau khi lập phiếu nhập kho (API 8)
public record ReceiptResponse(
        String receiptCode,
        OffsetDateTime receivedAt,
        List<ReceiptLineResponse> lines,
        List<ReceiptWarningDto> warnings
) {
    public record ReceiptLineResponse(
            int lineNo,
            Long productId,
            Long batchId,
            String batchCode,
            @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate expiryDate,
            Long importLayerId,
            BigDecimal baseQuantity,
            BigDecimal unitCostBase
    ) {
    }

    public record ReceiptWarningDto(
            int lineNo,
            String reason
    ) {
    }
}
