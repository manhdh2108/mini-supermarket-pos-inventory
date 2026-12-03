package com.pse.minisupermarket.dto.pos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

// DTO phản hồi hóa đơn sau khi chốt đơn (API 13) - không chứa giá vốn
public record OrderResponse(
        Long orderId,
        String orderCode,
        LocalDate businessDate,
        OffsetDateTime createdAt,
        CashierDto cashier,
        String paymentMethod,
        List<OrderLineDto> items,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        BigDecimal cashReceived,
        BigDecimal changeAmount
) {
    public record CashierDto(
            Long id,
            String fullName
    ) {
    }

    public record OrderLineDto(
            int lineNo,
            Long productId,
            String sku,
            String productName,
            Long unitId,
            String unitName,
            BigDecimal quantity,
            BigDecimal baseQuantity,
            BigDecimal unitPrice,
            BigDecimal taxRate,
            boolean isTaxInclusive,
            BigDecimal lineNet,
            BigDecimal taxAmount,
            BigDecimal lineTotal,
            List<OrderLotDto> lots
    ) {
    }
}
