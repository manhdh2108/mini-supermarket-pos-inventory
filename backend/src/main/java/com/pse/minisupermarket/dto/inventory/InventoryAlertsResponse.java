package com.pse.minisupermarket.dto.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// DTO phản hồi cho API 10: cảnh báo tồn tối thiểu, cận hạn, hết hạn và chưa thiết lập ngưỡng
public record InventoryAlertsResponse(
        LocalDate businessDate,
        List<LowStockAlertDto> lowStock,
        List<NearExpiryAlertDto> nearExpiry,
        List<ExpiredAlertDto> expired,
        List<ThresholdNotSetAlertDto> thresholdNotSet
) {
    public record LowStockAlertDto(
            Long productId,
            String sku,
            String name,
            BigDecimal sellableQty,
            BigDecimal minStockThreshold
    ) {
    }

    public record NearExpiryAlertDto(
            Long productId,
            String sku,
            Long batchId,
            String batchCode,
            LocalDate expiryDate,
            long daysToExpiry,
            BigDecimal qty,
            int warnDays
    ) {
    }

    public record ExpiredAlertDto(
            Long productId,
            String sku,
            Long batchId,
            String batchCode,
            LocalDate expiryDate,
            long daysToExpiry,
            BigDecimal qty
    ) {
    }

    public record ThresholdNotSetAlertDto(
            Long productId,
            String sku,
            String name
    ) {
    }
}
