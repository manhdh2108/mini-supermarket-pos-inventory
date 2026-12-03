package com.pse.minisupermarket.dto.pos;

import java.math.BigDecimal;
import java.util.List;

// DTO yêu cầu chốt đơn tiền mặt (API 13)
public record CompleteOrderRequest(
        String paymentMethod,
        BigDecimal cashReceived,
        BigDecimal expectedTotal,
        List<CartItemRequest> items
) {
}
