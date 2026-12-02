package com.pse.minisupermarket.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// DTO phản hồi báo cáo nhập - xuất - tồn theo kỳ (API 16)
public record StockMovementReportResponse(
        LocalDate from,
        LocalDate to,
        List<StockMovementRowDto> rows
) {
    public record StockMovementRowDto(
            Long productId,
            String sku,
            String name,
            String baseUnit,
            BigDecimal openingQty,
            BigDecimal receiptQty,
            BigDecimal saleQty,
            BigDecimal adjustInQty,
            BigDecimal adjustOutQty,
            BigDecimal closingQty
    ) {
    }
}
