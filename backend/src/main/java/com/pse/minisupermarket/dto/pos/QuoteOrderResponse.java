package com.pse.minisupermarket.dto.pos;

import java.math.BigDecimal;
import java.util.List;

// DTO phản hồi tạm tính giỏ hàng (API 12) - không có thông tin đơn đã chốt và không có giá vốn
public record QuoteOrderResponse(
        String paymentMethod,
        List<QuoteLineDto> items,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal totalAmount
) {
    public record QuoteLineDto(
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
            boolean enoughStock,
            List<OrderLotDto> lots
    ) {
    }
}
