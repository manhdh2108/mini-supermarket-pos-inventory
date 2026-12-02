package com.pse.minisupermarket.dto.inventory;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

// DTO phản hồi cho API 9: tra tồn kho theo sản phẩm, lô và lớp nhập
public record ProductStockResponse(
        Long productId,
        String sku,
        String name,
        String baseUnit,
        boolean isDiscrete,
        BigDecimal physicalQty,
        BigDecimal sellableQty,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal minStockThreshold,
        List<BatchStockDto> batches
) {
    public record BatchStockDto(
            Long batchId,
            String batchCode,
            @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate expiryDate,
            String status,
            @JsonInclude(JsonInclude.Include.ALWAYS) Long daysToExpiry,
            boolean sellable,
            List<LayerStockDto> layers
    ) {
    }

    public record LayerStockDto(
            Long importLayerId,
            String receiptCode,
            OffsetDateTime receivedAt,
            BigDecimal unitCost,
            BigDecimal initialQty,
            BigDecimal availableQty
    ) {
    }
}
